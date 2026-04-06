// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title DIDRegistry
 * @dev 可信数据空间去中心化身份注册合约
 * 存储节点 DID 与公钥/访问凭证字典的映射
 */
contract DIDRegistry {
    address public owner;
    mapping(address => bool) public registrars;
    // 映射: DID (如 did:tds:1234) => 公钥/相关凭证信息序列化后的JSON
    mapping(string => string) private _didDocumentMap;
    // 映射: 记录 DID 是否已激活
    mapping(string => bool) private _isActive;

    event DIDRegistered(string indexed did, string documentInfo);
    event DIDDeactivated(string indexed did);
    event RegistrarUpdated(address indexed registrar, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyRegistrar() {
        require(registrars[msg.sender], "Only authorized registrar can perform this action");
        _;
    }

    constructor() {
        owner = msg.sender;
        registrars[msg.sender] = true;
        emit RegistrarUpdated(msg.sender, true);
    }

    function setRegistrar(address _registrar, bool _enabled) public onlyOwner {
        require(_registrar != address(0), "Registrar must be a valid address");
        registrars[_registrar] = _enabled;
        emit RegistrarUpdated(_registrar, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    function registerDID(string memory _did, string memory _docInfo) public onlyRegistrar {
        require(bytes(_did).length > 0, "DID must not be empty");
        require(!_isActive[_did], "DID is already registered and active");
        
        _didDocumentMap[_did] = _docInfo;
        _isActive[_did] = true;
        
        emit DIDRegistered(_did, _docInfo);
    }

    function getDIDDocument(string memory _did) public view returns (string memory) {
        require(_isActive[_did], "DID is inactive or not found");
        return _didDocumentMap[_did];
    }
    
    function deactivateDID(string memory _did) public onlyRegistrar {
        require(_isActive[_did], "DID is already inactive");
        _isActive[_did] = false;
        
        emit DIDDeactivated(_did);
    }
}
