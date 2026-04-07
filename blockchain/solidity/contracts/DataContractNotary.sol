// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title DataContractNotary
 * @dev 数据合约存证合约
 * 当 EDC 连接器端完成数据协商与实际的数据分发后，记录交易流水（不可抵赖保证）
 */
contract DataContractNotary {
    address public owner;
    mapping(address => bool) public recorders;

    enum TransferStatus {
        NONE,
        INITIATED,
        COMPLETED,
        FAILED
    }
    
    struct TransferLog {
        string contractId;    // EDC 协商产生的数据协议 ID
        string providerDid;   // 提供方 DID
        string consumerDid;   // 消费者 DID
        string dataHash;      // 数据文件 / 数据结果的 SHA256 哈希
        uint256 initiatedAt;  // 发起时戳
        uint256 completedAt;  // 完成时戳
        uint256 updatedAt;    // 最近一次状态更新时间
        TransferStatus status;
        string failureReason;
    }

    // 根据合约ID对应其传输状态日志
    mapping(string => TransferLog) private transferLogs;

    // 事件
    event TransferInitiated(string indexed contractId, string providerDid, string consumerDid);
    event TransferCompleted(string indexed contractId, string dataHash);
    event TransferFailed(string indexed contractId, string reason);
    event RecorderUpdated(address indexed recorder, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyRecorder() {
        require(recorders[msg.sender], "Only authorized recorder can perform this action");
        _;
    }

    constructor() {
        owner = msg.sender;
        recorders[msg.sender] = true;
        emit RecorderUpdated(msg.sender, true);
    }

    function setRecorder(address _recorder, bool _enabled) public onlyOwner {
        require(_recorder != address(0), "Recorder must be a valid address");
        recorders[_recorder] = _enabled;
        emit RecorderUpdated(_recorder, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    // 发起数据交易记录 (一般由 EDC Negotiation 成功后挂起)
    function initiateTransfer(
        string memory _contractId, 
        string memory _providerDid, 
        string memory _consumerDid
    ) public onlyRecorder {
        require(bytes(_contractId).length > 0, "Contract ID must not be empty");
        require(!transferExists(_contractId), "Transfer already initiated");
        
        transferLogs[_contractId] = TransferLog({
            contractId: _contractId,
            providerDid: _providerDid,
            consumerDid: _consumerDid,
            dataHash: "",
            initiatedAt: block.timestamp,
            completedAt: 0,
            updatedAt: block.timestamp,
            status: TransferStatus.INITIATED,
            failureReason: ""
        });
        
        emit TransferInitiated(_contractId, _providerDid, _consumerDid);
    }

    // 完成数据传输 (一般由 EDC 数据面传输结束后，消费者提供并签名哈希调用)
    function completeTransfer(string memory _contractId, string memory _dataHash) public onlyRecorder {
        TransferLog storage logDetails = transferLogs[_contractId];
        
        require(transferExists(_contractId), "Transfer has not been initiated");
        require(logDetails.status == TransferStatus.INITIATED, "Transfer is not in INITIATED state");
        require(bytes(_dataHash).length > 0, "Data hash must not be empty");
        
        logDetails.dataHash = _dataHash;
        logDetails.completedAt = block.timestamp;
        logDetails.updatedAt = block.timestamp;
        logDetails.status = TransferStatus.COMPLETED;
        logDetails.failureReason = "";
        
        emit TransferCompleted(_contractId, _dataHash);
    }

    function markTransferFailed(string memory _contractId, string memory _reason) public onlyRecorder {
        TransferLog storage logDetails = transferLogs[_contractId];

        require(transferExists(_contractId), "Transfer has not been initiated");
        require(logDetails.status != TransferStatus.COMPLETED, "Completed transfer cannot be marked failed");

        logDetails.updatedAt = block.timestamp;
        logDetails.status = TransferStatus.FAILED;
        logDetails.failureReason = _reason;

        emit TransferFailed(_contractId, _reason);
    }

    function transferExists(string memory _contractId) public view returns (bool) {
        return bytes(transferLogs[_contractId].contractId).length > 0;
    }

    function getTransferLog(string memory _contractId)
        public
        view
        returns (
            string memory contractId,
            string memory providerDid,
            string memory consumerDid,
            string memory dataHash,
            uint8 status,
            uint256 initiatedAt,
            uint256 completedAt,
            uint256 updatedAt,
            string memory failureReason
        )
    {
        TransferLog storage logDetails = transferLogs[_contractId];
        require(transferExists(_contractId), "Transfer has not been initiated");

        return (
            logDetails.contractId,
            logDetails.providerDid,
            logDetails.consumerDid,
            logDetails.dataHash,
            uint8(logDetails.status),
            logDetails.initiatedAt,
            logDetails.completedAt,
            logDetails.updatedAt,
            logDetails.failureReason
        );
    }
}
